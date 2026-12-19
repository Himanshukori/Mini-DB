@echo off
if not exist out mkdir out
javac -d out src\main\java\com\minidb\cli\CliShell.java src\main\java\com\minidb\MiniDbApplication.java
if %errorlevel% neq 0 exit /b %errorlevel%
java -cp out com.minidb.MiniDbApplication %*
