#include <jni.h>
#include <string>
#include "node.h"
extern "C" JNIEXPORT void JNICALL Java_com_tidalhoster_app_NodeService_startNode(JNIEnv* e, jobject, jstring script) {
  const char* s = e->GetStringUTFChars(script, nullptr);
  static std::string buf = std::string("node") + '\0' + s + '\0';
  static char* argv[] = { &buf[0], &buf[5], nullptr };
  node::Start(2, argv);
}
