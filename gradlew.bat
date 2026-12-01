@echo off
setlocal
set "LOCAL_JDK=C:\Users\angel\OneDrive\Desktop\trabajo\AppSaludo\.gradle-dist\jdk21\jdk-21.0.13.0.2+1"
set "LOCAL_GRADLE=C:\Users\angel\OneDrive\Desktop\trabajo\AppSaludo\.gradle-dist\gradle-8.12\bin\gradle.bat"

if exist "%LOCAL_JDK%\bin\java.exe" (
    set "JAVA_HOME=%LOCAL_JDK%"
)

if exist "%LOCAL_GRADLE%" (
    call "%LOCAL_GRADLE%" %*
    exit /b %ERRORLEVEL%
)

gradle %*
exit /b %ERRORLEVEL%
