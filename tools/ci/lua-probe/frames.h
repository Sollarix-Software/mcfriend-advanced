#ifndef BORYA_CI_FRAMES_H
#define BORYA_CI_FRAMES_H

#include <stdbool.h>
#include <stdint.h>

#include <jansson.h>

struct session {
    uint32_t run;
    uint32_t request;
    uint32_t tick;
    uint32_t step;
};

/* Start with a zeroed session. A successful receive gives the caller one reference.
 * Reply takes the full wire code and consumes the body even on failure. */
bool receive_frame(struct session *s, unsigned command, json_t **body);
bool reply_frame(const struct session *s, unsigned code, json_t *body);

#endif
