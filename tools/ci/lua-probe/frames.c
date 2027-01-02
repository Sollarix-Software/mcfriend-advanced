/* BL v1 transport for the single-step, play-only fixture. The parent owns timeouts. */
#include "frames.h"

#include <arpa/inet.h>
#include <errno.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

enum { HEADER_SIZE = 24, MAX_BODY = 1024 * 1024, MAX_DEPTH = 16 };
static const uint8_t commands[] = {1, 2, 3, 4, 6};

static bool transfer(void *data, size_t remaining, bool send) {
    uint8_t *p = data;
    while (remaining > 0) {
        ssize_t n = send ? write(STDOUT_FILENO, p, remaining) : read(STDIN_FILENO, p, remaining);
        if (n < 0 && errno == EINTR) continue;
        if (n <= 0) return false;
        p += n;
        remaining -= (size_t)n;
    }
    return true;
}

static uint32_t load32(const uint8_t *src) {
    uint32_t value;
    memcpy(&value, src, sizeof value);
    return ntohl(value);
}

static void store32(uint8_t *dest, uint32_t value) {
    value = htonl(value);
    memcpy(dest, &value, sizeof value);
}

/* Bound nesting before entering the recursive parser. Jansson checks the actual
 * JSON grammar, UTF-8, surrogate pairs, duplicate keys and end of input. */
static bool bounded_json(const char *data, size_t size) {
    if (size >= 3 && memcmp(data, "\xef\xbb\xbf", 3) == 0) return false;
    size_t end = size;
    while (end && (data[end - 1] == ' ' || data[end - 1] == '\t')) --end;
    if (!end || data[end - 1] != '}') return false;

    bool quoted = false;
    unsigned depth = 0;
    for (size_t i = 0; i < end; ++i) {
        char c = data[i];
        if (c == '\0') return false;
        if (quoted && c == '\\') {
            ++i;
        } else if (c == '"') {
            quoted = !quoted;
        } else if (!quoted && (c == '{' || c == '[')) {
            if (++depth > MAX_DEPTH) return false;
        } else if (!quoted && (c == '}' || c == ']')) {
            if (!depth) return false;
            --depth;
        }
    }
    return !quoted && !depth;
}

bool receive_frame(struct session *s, unsigned command, json_t **body) {
    *body = NULL;
    uint8_t head[HEADER_SIZE];
    if (s->request >= sizeof commands || command != commands[s->request]
            || !transfer(head, sizeof head, false)
            || head[0] != 'B' || head[1] != 'L' || head[2] != 1 || head[3] != command) {
        return false;
    }
    uint32_t size = load32(head + 4);
    struct session next = {
        .run = load32(head + 8), .tick = load32(head + 12),
        .step = load32(head + 16), .request = load32(head + 20)
    };
    if (size < 2 || size > MAX_BODY || !next.run || (s->run && next.run != s->run)
            || next.request != s->request + 1
            || next.tick != (command == 4 ? 10u : 0u)
            || next.step != (command == 4 ? 1u : 0u)) {
        return false;
    }

    char *data = malloc(size);
    if (!data) return false;
    json_t *obj = NULL;
    if (transfer(data, size, false) && bounded_json(data, size)) {
        obj = json_loadb(data, size, JSON_REJECT_DUPLICATES, NULL);
    }
    free(data);
    if (!json_is_object(obj)) {
        json_decref(obj);
        return false;
    }
    *s = next;
    *body = obj;
    return true;
}

bool reply_frame(const struct session *s, unsigned code, json_t *body) {
    bool sent = false;
    if (s->request && s->request <= sizeof commands && json_is_object(body)
            && (code == 0xff || code == (0x80u | commands[s->request - 1]))) {
        size_t size = json_dumpb(body, NULL, 0, JSON_COMPACT);
        if (size >= 2 && size <= MAX_BODY) {
            uint8_t head[HEADER_SIZE] = {'B', 'L', 1, (uint8_t)code};
            store32(head + 4, (uint32_t)size);
            store32(head + 8, s->run);
            store32(head + 12, s->tick);
            store32(head + 16, s->step);
            store32(head + 20, s->request);
            char *data = malloc(size);
            sent = data && json_dumpb(body, data, size, JSON_COMPACT) == size
                && bounded_json(data, size) && transfer(head, sizeof head, true)
                && transfer(data, size, true);
            free(data);
        }
    }
    json_decref(body);
    return sent;
}
