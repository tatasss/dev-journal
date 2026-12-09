@echo off
rem dev-journal (D-0007) : lance le jar livré dans le même dossier que ce script.
java -jar "%~dp0dev-journal.jar" %*
exit /b %ERRORLEVEL%
