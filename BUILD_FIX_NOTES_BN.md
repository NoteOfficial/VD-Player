# Build Fix Notes

Screenshot diagnosis:
- `testDebugUnitTest` and `lintDebug` passed in the supplied run.
- `assembleRelease` failed.
- The visible root exception mentions KSP's relocated IntelliJ `ApplicationManager.getApplication()` returning null.
- The previous project pinned AGP 9.1.1 / Gradle 9.3.1 / Kotlin 2.4.21 / KSP 2.3.5. This combination is replaced with a conservative aligned toolchain: AGP 8.13.2, Gradle 8.13, Kotlin 2.2.21, KSP 2.2.21-2.0.4, JDK 17.
- The prior release signing configuration expected a local `my-upload-key.jks` and environment passwords that the workflow did not create/provide. The new workflow prepares a signing key and enables v1/v2/v3 APK signing.
- The prior CI did not match the requested release build reliably; the new CI explicitly runs both `assembleDebug` and `assembleRelease` and verifies each APK.
- Android SDK minor API 36.1 DSL was removed; compileSdk is pinned to API 36 for AGP 8.13 compatibility.

Important:
- This archive was statically inspected and patched. A real GitHub-hosted Actions run was not available from this environment, so success is not claimed until the repository executes the workflow.
- If temporary signing key fallback is used, each run can have a different signing identity. Configure the four documented GitHub secrets with one persistent keystore for update-compatible production releases.
