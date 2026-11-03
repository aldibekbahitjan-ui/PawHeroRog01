@echo off
chcp 65001 >nul
echo.
echo ==========================================
echo ActivityPet clean rebuild helper
echo ==========================================
echo.
echo IMPORTANT:
echo Put this project in a folder WITHOUT "!" in the path.
echo Good example:
echo C:\Users\aldib\Desktop\ActivityPet200
echo.

if "%CD%" neq "%CD:!=%" (
    echo ERROR: Current path contains "!".
    echo Move the project to a folder without "!" and run again.
    pause
    exit /b 1
)

call gradlew.bat --stop

if exist ".gradle" rmdir /s /q ".gradle"
if exist "build" rmdir /s /q "build"
if exist "mobile\build" rmdir /s /q "mobile\build"
if exist "shared\build" rmdir /s /q "shared\build"
if exist "wear\build" rmdir /s /q "wear\build"

echo.
echo Clean finished.
echo Now Android Studio:
echo  - File ^> Sync Project with Gradle Files
echo  - Build ^> Clean Project
echo  - Build ^> Rebuild Project
echo.
pause
