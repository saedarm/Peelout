@echo off
rem Peel Out! on PC (keyboard). Builds once, then runs the jar.
cd /d "%~dp0"
set "JAVA=java"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java"
if not defined JAVA_HOME if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" set "JAVA=C:\Program Files\Android\Android Studio\jbr\bin\java.exe"
if not exist lwjgl3\build\libs\PeelOut.jar (
  call gradlew.bat lwjgl3:dist
  if errorlevel 1 goto fail
)
"%JAVA%" -jar lwjgl3\build\libs\PeelOut.jar %*
if errorlevel 1 goto fail
goto :eof
:fail
echo Something went wrong. See the messages above.
pause
