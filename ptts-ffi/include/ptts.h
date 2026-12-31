// CPU C interface to Phonon, called through JNA by android/PhononTTS.kt.
// Declared by hand: keep it in step with ../src/lib.rs, which documents each call in full.
#ifndef PTTS_H
#define PTTS_H

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#define PTTS_UNIT_CPU 0
#define PTTS_UNIT_ANE 2

typedef struct PttsHandle PttsHandle;

/// One utterance's timings. The audio itself went to the callback.
typedef struct {
    uint32_t frames;
    size_t samples;   // 24 kHz mono samples delivered
    double ttfa_ms;   // from the call to the first audio
    double total_ms;
} PttsResult;

/// Called with one or more frames on the thread that called ptts_speak. Return false to stop.
typedef bool (*PttsFrameFn)(const float *pcm, size_t n, void *user);

/// Load a checkpoint folder with PTTS_UNIT_CPU. `lang` is en, fr, de, es, pt, ar, hi, ko, pl,
/// sv, fi, no, it, nl, ja or none. On failure returns NULL; call ptts_last_error(NULL) on
/// the same thread for details.
PttsHandle *ptts_new(const char *dir, uint32_t unit, const char *lang);
bool ptts_speak(PttsHandle *h, const char *text, PttsFrameFn cb, void *user, PttsResult *out);
/// NUL-separated voice names, ending in a second NUL. Borrowed.
const char *ptts_voices(const PttsHandle *h);
bool ptts_set_voice(PttsHandle *h, const char *name);
/// Add the voice file at `path` (from the voice catalog or Gradium Studio, say) as `name`, replacing
/// a voice of that name. The file can be anywhere. A file made for another model is refused. The
/// block ptts_voices returned before is invalid after a success.
bool ptts_add_voice(PttsHandle *h, const char *name, const char *path);
/// Normalize text as `lang` (a code ptts_new takes, or none) from the next ptts_speak on, with no reload.
bool ptts_set_language(PttsHandle *h, const char *lang);
/// The languages the model was trained for, NUL-separated like ptts_voices. Borrowed.
const char *ptts_languages(const PttsHandle *h);
/// Sample at `temperature` from the next ptts_speak on: higher varies more, 0 removes the
/// randomness. The default is the model's. False for a negative, infinite or NaN temperature.
bool ptts_set_temperature(PttsHandle *h, float temperature);
/// Seed the sampling from every ptts_speak on until it is set again: on the same device and model,
/// the same seed gives the same audio, another seed another take of the same text.
void ptts_set_seed(PttsHandle *h, uint64_t seed);
/// The last error on `h`, or the last ptts_new failure on this thread when `h` is NULL.
const char *ptts_last_error(const PttsHandle *h);
void ptts_free(PttsHandle *h);

#endif
