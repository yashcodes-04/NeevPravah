@REM Maven Wrapper — delegates to installed Maven at %USERPROFILE%\tools\maven\apache-maven-3.9.9
@ECHO OFF
SETLOCAL
SET "MVN_CMD=%USERPROFILE%\tools\maven\apache-maven-3.9.9\bin\mvn.cmd"
IF NOT EXIST "%MVN_CMD%" (
    ECHO ERROR: Maven not found at %MVN_CMD%
    EXIT /B 1
)
CALL "%MVN_CMD%" %*
ENDLOCAL
