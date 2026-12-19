#include "meth.h"
#include "openat.h"
#include "read_cert.h"
#include "SHA1.h"

// NagramLite: the upstream anti-tamper check pinned NextAlone's release cert
// (SHA1 3A0F57FE...) and returned JNI_ERR from JNI_OnLoad on any rebuild,
// which left every JNI method unregistered and the app stuck on the splash.
// Custom-signed forks must pass, so the check is disabled here.

extern "C" {
int verifySign(JNIEnv *env) {
    (void) env;
    return JNI_OK;
}
}
