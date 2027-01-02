/* One trusted CI fixture, no BL protocol or game data. Linux x86-64 only. */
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

static bool send_line(const char *line) {
    size_t size = strlen(line);
    ssize_t written;
    do {
        written = write(1, line, size);
    } while (written < 0 && errno == EINTR);
    return written == (ssize_t)size;
}

static bool utf8(const unsigned char *data, size_t size) {
    for (size_t i = 0; i < size;) {
        unsigned lead = data[i++];
        if (lead < 0x80) continue;
        if (lead < 0xc2 || lead > 0xf4) return false;
        unsigned count = lead < 0xe0 ? 1 : lead < 0xf0 ? 2 : 3;
        if (size - i < count) return false;
        unsigned next = data[i];
        if ((lead == 0xe0 && next < 0xa0) || (lead == 0xed && next >= 0xa0)
                || (lead == 0xf0 && next < 0x90) || (lead == 0xf4 && next >= 0x90)) {
            return false;
        }
        while (count-- > 0) {
            if ((data[i++] & 0xc0) != 0x80) return false;
        }
    }
    return true;
}

struct budget {
    size_t used;
    struct timespec start;
    unsigned instructions;
    bool stopped;
    bool clock_failed;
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

static bool run(const char *source, size_t length) {
    struct budget budget = {0};
    lua_State *lua = lua_newstate(allocate, &budget);
    if (lua == NULL) return send_line("ERROR memory\n");

    /* No libraries, host callbacks, or untrusted chunk names. Time only the active step. */
    int status = luaL_loadbufferx(lua, source, length, "ci", "t");
    if (status == LUA_OK) {
        lua_sethook(lua, count_instruction, LUA_MASKCOUNT, 1);
        if (clock_gettime(CLOCK_MONOTONIC, &budget.start) != 0) {
            lua_close(lua);
            return false;
        }
        status = lua_pcall(lua, 0, LUA_MULTRET, 0);
        if (expired(&budget)) budget.stopped = true;
    }

    char result[64];
    const char *line;
    if (status == LUA_ERRMEM) line = "ERROR memory\n";
    else if (status == LUA_ERRSYNTAX) line = "ERROR syntax\n";
    else if (budget.stopped) line = "ERROR budget\n";
    else if (status != LUA_OK || lua_gettop(lua) != 1 || !lua_isinteger(lua, 1)) {
        line = "ERROR runtime\n";
    } else {
        int n = snprintf(result, sizeof result, "OK " LUA_INTEGER_FMT "\n", lua_tointeger(lua, 1));
        line = n > 0 && (size_t)n < sizeof result ? result : NULL;
    }
    lua_close(lua);
    return !budget.clock_failed && line != NULL && send_line(line);
}

int main(void) {
    static unsigned char source[SOURCE_LIMIT + 1];
    if (!isolate() || !send_line("READY\n")) _exit(1);
    size_t length = 0;
    while (length < sizeof source) {
        ssize_t n = read(0, source + length, sizeof source - length);
        if (n == 0) break;
        if (n < 0) {
            if (errno == EINTR) continue;
            _exit(1);
        }
        length += (size_t)n;
    }
    bool ok = length <= SOURCE_LIMIT && utf8(source, length)
        ? run((const char *)source, length) : send_line("ERROR syntax\n");
    _exit(ok ? 0 : 1);
}
