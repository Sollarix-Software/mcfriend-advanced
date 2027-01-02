/* One fixed BL v1 play session per isolated process. Linux x86-64 only. */
#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif

#include <errno.h>
#include <fcntl.h>
#include <limits.h>
#include <malloc.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/prctl.h>
#include <sys/resource.h>
#include <sys/socket.h>
#include <sys/stat.h>
#include <time.h>
#include <unistd.h>

#include <lua.h>
#include <lauxlib.h>
#include <seccomp.h>
#include "frames.h"

#if !defined(__linux__) || !defined(__x86_64__) || defined(__ILP32__) || LUA_VERSION_NUM != 504
#error "The CI probe requires Linux x86-64 and PUC-Lua 5.4"
#endif

enum {
    SOURCE_LIMIT = 64 * 1024,
    VM_LIMIT = 1024 * 1024,
    PROCESS_LIMIT = 16 * 1024 * 1024,
    INSTRUCTIONS = 20000,
    STEP_NS = 5000000
};

static bool pipe_end(int fd, int mode) {
    struct stat status;
    int flags = fcntl(fd, F_GETFL);
    return flags >= 0 && (flags & O_ACCMODE) == mode
        && fstat(fd, &status) == 0 && S_ISFIFO(status.st_mode);
}

static bool limit(int resource, rlim_t maximum) {
    const struct rlimit bounds = {maximum, maximum};
    return setrlimit(resource, &bounds) == 0;
}

static bool isolate(void) {
    if (!pipe_end(0, O_RDONLY) || !pipe_end(1, O_WRONLY)
            || close_range(2, UINT_MAX, 0) != 0 || clearenv() != 0
            || !limit(RLIMIT_NOFILE, 2) || !limit(RLIMIT_CORE, 0)
            || !limit(RLIMIT_FSIZE, 0) || !limit(RLIMIT_NPROC, 0)
            || !limit(RLIMIT_CPU, 1) || !limit(RLIMIT_AS, PROCESS_LIMIT)
            || prctl(PR_SET_DUMPABLE, 0L, 0L, 0L, 0L) != 0
            || prctl(PR_SET_NO_NEW_PRIVS, 1L, 0L, 0L, 0L) != 0
            || mallopt(M_MMAP_MAX, 0) == 0) {
        return false;
    }

    /* glibc's single heap can grow with brk. No mmap, mprotect or executable mappings. */
    scmp_filter_ctx filter = seccomp_init(SCMP_ACT_ERRNO(EPERM));
    if (filter == NULL) return false;
    bool installed =
        seccomp_rule_add(filter, SCMP_ACT_ALLOW, SCMP_SYS(read), 1, SCMP_A0(SCMP_CMP_EQ, 0, 0)) == 0
        && seccomp_rule_add(filter, SCMP_ACT_ALLOW, SCMP_SYS(write), 1, SCMP_A0(SCMP_CMP_EQ, 1, 0)) == 0
        && seccomp_rule_add(filter, SCMP_ACT_ALLOW, SCMP_SYS(clock_gettime), 1,
                            SCMP_A0(SCMP_CMP_EQ, CLOCK_MONOTONIC, 0)) == 0
        && seccomp_rule_add(filter, SCMP_ACT_ALLOW, SCMP_SYS(brk), 0) == 0
        && seccomp_rule_add(filter, SCMP_ACT_ALLOW, SCMP_SYS(exit_group), 0) == 0
        && seccomp_rule_add(filter, SCMP_ACT_ALLOW, SCMP_SYS(exit), 0) == 0
        && seccomp_load(filter) == 0;
    seccomp_release(filter);
    if (!installed) return false;

    /* EPERM specifically, not EMFILE from the descriptor limit. */
    if (open("/dev/null", O_RDONLY) != -1 || errno != EPERM) return false;
    if (socket(AF_INET, SOCK_STREAM, 0) != -1 || errno != EPERM) return false;
    struct timespec now;
    return clock_gettime(CLOCK_MONOTONIC, &now) == 0;
}

struct budget {
    size_t used;
    struct timespec start;
    unsigned instructions;
    bool stopped;
    bool clock_failed;
    int micros;
    int handler;
    bool flag;
    bool active;
    bool written;
    bool lit;
};

static void *allocate(void *context, void *ptr, size_t old, size_t size) {
    struct budget *budget = context;
    if (ptr == NULL) old = 0; /* Lua passes a type tag for new objects. */
    if (old > budget->used) return NULL;
    size_t other = budget->used - old;
    if (size == 0) {
        free(ptr);
        budget->used = other;
        return NULL;
    }
    if (size > VM_LIMIT - other) return NULL;
    void *result = realloc(ptr, size);
    if (result != NULL) budget->used = other + size;
    return result;
}

static bool expired(struct budget *budget) {
    struct timespec now;
    if (clock_gettime(CLOCK_MONOTONIC, &now) != 0) {
        budget->clock_failed = true;
        return true;
    }
    int64_t elapsed = (now.tv_sec - budget->start.tv_sec) * 1000000000LL
        + now.tv_nsec - budget->start.tv_nsec;
    if (elapsed < STEP_NS) budget->micros = (int)(elapsed / 1000);
    return elapsed >= STEP_NS;
}

static void count_instruction(lua_State *lua, lua_Debug *debug) {
    (void)debug;
    void *context;
    lua_getallocf(lua, &context);
    struct budget *budget = context;
    if (++budget->instructions > INSTRUCTIONS || expired(budget)) {
        budget->stopped = true;
        lua_pushnil(lua);
        lua_error(lua);
    }
}

/* This CI profile implements exactly one flag and one event. No Lua libraries. */
static struct budget *account(lua_State *lua) {
    void *context;
    lua_getallocf(lua, &context);
    return context;
}

static bool named(lua_State *lua, int index, const char *name) {
    return lua_type(lua, index) == LUA_TSTRING && lua_rawlen(lua, index) == strlen(name)
        && strcmp(lua_tostring(lua, index), name) == 0;
}

static int flag(lua_State *lua) {
    struct budget *b = account(lua);
    if (b->flag || lua_gettop(lua) != 2 || !named(lua, 1, "lit")
            || !lua_isboolean(lua, 2) || lua_toboolean(lua, 2)) return luaL_error(lua, "flag");
    b->flag = true;
    return 0;
}

static int use_panel(lua_State *lua) {
    if (lua_gettop(lua) != 1 || !named(lua, 1, "panel")) return luaL_error(lua, "event");
    lua_pushlightuserdata(lua, account(lua));
    return 1;
}

static int on(lua_State *lua) {
    struct budget *b = account(lua);
    if (!b->flag || b->handler || lua_gettop(lua) != 3 || !named(lua, 1, "turn_on")
            || !lua_islightuserdata(lua, 2) || lua_touserdata(lua, 2) != b
            || !lua_isfunction(lua, 3) || lua_iscfunction(lua, 3)) return luaL_error(lua, "handler");
    b->handler = luaL_ref(lua, LUA_REGISTRYINDEX);
    return 0;
}

static int set_lit(lua_State *lua) {
    struct budget *b = account(lua);
    if (!b->active || b->written || lua_gettop(lua) != 2 || !named(lua, 1, "lit")
            || !lua_isboolean(lua, 2)) return luaL_error(lua, "state");
    b->written = true;
    b->lit = lua_toboolean(lua, 2);
    return 0;
}

/* Build all Lua objects inside protected calls so an allocation failure cannot panic. */
static int setup(lua_State *lua) {
    lua_newtable(lua);
    lua_pushcfunction(lua, flag);
    lua_setfield(lua, -2, "flag");
    lua_pushcfunction(lua, on);
    lua_setfield(lua, -2, "on");
    lua_setglobal(lua, "map");
    lua_newtable(lua);
    lua_pushcfunction(lua, use_panel);
    lua_setfield(lua, -2, "use");
    lua_setglobal(lua, "event");
    lua_newtable(lua);
    lua_pushcfunction(lua, set_lit);
    lua_setfield(lua, -2, "set");
    lua_setglobal(lua, "state");
    return 0;
}

static int invoke(lua_State *lua) {
    lua_rawgeti(lua, LUA_REGISTRYINDEX, account(lua)->handler);
    lua_newtable(lua);
    lua_pushinteger(lua, 10);
    lua_setfield(lua, -2, "tick");
    lua_pushliteral(lua, "use");
    lua_setfield(lua, -2, "kind");
    lua_pushliteral(lua, "panel");
    lua_setfield(lua, -2, "target");
    lua_newtable(lua);
    lua_pushliteral(lua, "player");
    lua_setfield(lua, -2, "role");
    lua_setfield(lua, -2, "data");
    lua_call(lua, 1, LUA_MULTRET);
    return lua_gettop(lua);
}

static const char *execute(lua_State *lua, struct budget *b) {
    b->instructions = 0;
    lua_sethook(lua, count_instruction, LUA_MASKCOUNT, 1);
    if (clock_gettime(CLOCK_MONOTONIC, &b->start) != 0) return "clock";
    int status = lua_pcall(lua, 0, LUA_MULTRET, 0);
    if (expired(b)) b->stopped = true;
    lua_sethook(lua, NULL, 0, 0);
    if (b->clock_failed) return "clock";
    if (status == LUA_ERRMEM) return "memory";
    if (b->stopped) return "budget_exceeded";
    if (status != LUA_OK || lua_gettop(lua) != 0) return "runtime";
    return NULL;
}

static bool failure(struct session *s, const char *reason) {
    return reply_frame(s, 0xff, json_pack("{s:s}", "reason", reason));
}

static bool command_matches(struct session *s, unsigned command, const char *expected) {
    json_t *body = NULL;
    if (!receive_frame(s, command, &body)) return false;
    json_t *fixture = json_loads(expected, 0, NULL);
    bool ok = fixture != NULL && json_equal(body, fixture);
    json_decref(fixture);
    json_decref(body);
    return ok;
}

static bool source_frame(struct session *s, char *source, size_t *length) {
    json_t *object = NULL;
    if (!receive_frame(s, 2, &object)) return false;
    const char *file, *text;
    bool ok = json_unpack(object, "{s:s,s:s!}", "file", &file, "text", &text) == 0
        && strcmp(file, "scripts/main.lua") == 0;
    if (ok) {
        *length = json_string_length(json_object_get(object, "text"));
        ok = *length <= SOURCE_LIMIT;
        if (ok) memcpy(source, text, *length);
    }
    json_decref(object);
    return ok;
}

static bool play(struct session *s, lua_State *lua, struct budget *b, bool stall) {
    static char source[SOURCE_LIMIT];
    size_t length = 0;
    if (!source_frame(s, source, &length) || !reply_frame(s, 0x82, json_object())
            || !command_matches(s, 3, "{\"files\":1,\"objects\":{\"panel\":{\"kind\":\"object\",\"type\":\"button\"}}}"))
        return false;

    lua_pushcfunction(lua, setup);
    if (lua_pcall(lua, 0, 0, 0) != LUA_OK) return failure(s, "memory");
    int status = luaL_loadbufferx(lua, source, length, "scripts/main.lua", "t");
    if (status != LUA_OK) return failure(s, status == LUA_ERRMEM ? "memory" : "syntax");
    const char *error = execute(lua, b);
    if (error != NULL) return failure(s, error);
    if (!b->flag || !b->handler) return failure(s, "registration");

    json_t *registration = json_pack("{s:[ss],s:i,s:i,s:i}", "declarations", "lit", "turn_on",
        "instructions", (int)b->instructions, "vmBytes", (int)b->used, "activeMicros", b->micros);
    if (!reply_frame(s, 0x83, registration) || !command_matches(s, 4,
            "{\"handler\":\"turn_on\",\"event\":{\"kind\":\"use\",\"target\":\"panel\",\"data\":{\"role\":\"player\"}},"
            "\"state\":{\"lit\":false},\"world\":{\"panel\":{\"powered\":true}},"
            "\"instructionsLeft\":100000,\"microsLeft\":5000,\"vmLimit\":1048576}")) return false;

    if (stall) {
        /* Simulate a native call that never answers. Only the parent can terminate it. */
        char unused;
        while (read(0, &unused, 1) < 0 && errno == EINTR) {}
        return false;
    }
    b->active = true;
    lua_pushcfunction(lua, invoke);
    error = execute(lua, b);
    if (error != NULL) return failure(s, error);
    if (!b->written) return failure(s, "missing_action");
    json_t *plan = json_pack("{s:[{s:s,s:[s,b]}],s:n,s:{s:i,s:i,s:i}}",
        "calls", "name", "state.set", "args", "lit", (int)b->lit, "result", "usage",
        "instructions", (int)b->instructions, "vmBytes", (int)b->used, "activeMicros", b->micros);
    return reply_frame(s, 0x84, plan) && command_matches(s, 6, "{}")
        && reply_frame(s, 0x86, json_object());
}

int main(int argc, char **argv) {
    bool stall = argc == 2 && strcmp(argv[1], "--stall-on-step") == 0;
    if (argc != 1 && !stall) _exit(1);
    json_object_seed(0);
    struct session session = {0};
    struct budget budget = {0};
    if (!isolate() || !command_matches(&session, 1,
        "{\"api\":\"borya.v1\",\"lua\":\"5.4\",\"mode\":\"play\",\"vmLimit\":1048576}")) _exit(1);
    lua_State *lua = lua_newstate(allocate, &budget);
    if (lua == NULL) _exit(1);
    bool ok = reply_frame(&session, 0x81, json_object()) && play(&session, lua, &budget, stall);
    lua_close(lua);
    _exit(ok && !budget.clock_failed && budget.used == 0 ? 0 : 1);
}
