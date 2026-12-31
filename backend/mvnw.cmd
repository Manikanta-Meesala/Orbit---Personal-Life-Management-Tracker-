@echo off
setlocal
if not exist "%JAVA_HOME%\bin\java.exe" (
    if exist "C:\Java\jdk-21\bin\java.exe" (
        set "JAVA_HOME=C:\Java\jdk-21"
    ) else if exist "C:\Program Files\Java\jdk-21\bin\java.exe" (
        set "JAVA_HOME=C:\Program Files\Java\jdk-21"
    )
)
set "MAVEN_WRAPPER_DIST=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.16\0daed3be3ebd1c706f0e69e8b07c6b73f5cc4ea3dfce72a8d0ec2e849ca2ddb0\bin\mvn.cmd"
if exist "%MAVEN_WRAPPER_DIST%" (
    call "%MAVEN_WRAPPER_DIST%" %*
    exit /b %ERRORLEVEL%
)
where mvn >nul 2>nul
if %ERRORLEVEL%==0 (
    call mvn %*
    exit /b %ERRORLEVEL%
)
echo Error: Maven 3.9.16 wrapper distribution not found and mvn is not on PATH.
exit /b 1
