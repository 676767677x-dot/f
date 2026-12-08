@echo off
setlocal
cd /d "%~dp0"

where java >nul 2>&1 || (echo Java 21 is required. & pause & exit /b 1)
where mvn >nul 2>&1 || (echo Maven is required. & pause & exit /b 1)

echo [1/3] Building BlixCornSMP...
call mvn clean package
if errorlevel 1 (echo Build failed. & pause & exit /b 1)

if not exist dist mkdir dist
copy /y target\BlixCornSMP.jar dist\BlixCornSMP.jar >nul

set "PS=%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe"
if exist "%PS%" (
  echo [2/3] Creating source ZIP...
  "%PS%" -NoProfile -ExecutionPolicy Bypass -Command "Compress-Archive -Path pom.xml,README.md,src -DestinationPath 'dist\BlixCornSMP-source.zip' -Force"
  echo [3/3] Creating plugin ZIP...
  "%PS%" -NoProfile -ExecutionPolicy Bypass -Command "Compress-Archive -Path 'target\BlixCornSMP.jar' -DestinationPath 'dist\BlixCornSMP-plugin.zip' -Force"
)

echo.
echo Build complete:
echo   dist\BlixCornSMP.jar
echo   dist\BlixCornSMP-plugin.zip
echo   dist\BlixCornSMP-source.zip
pause
endlocal
