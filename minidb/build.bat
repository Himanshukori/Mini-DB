@echo off
echo ==========================================
echo       Building MiniDB Executable...
echo ==========================================

call mvn clean package -DskipTests

if %ERRORLEVEL% == 0 (
    echo.
    echo ==========================================
    echo  SUCCESS! 
    echo  Your new executable is ready at: 
    echo  target\minidb.exe
    echo ==========================================
) else (
    echo.
    echo ==========================================
    echo  BUILD FAILED! Check the errors above.
    echo ==========================================
)

pause
