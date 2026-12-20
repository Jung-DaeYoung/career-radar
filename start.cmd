@echo off
rem Career Radar launcher: backend (:8080) and frontend (:5173) start minimized, then the browser opens.
rem To stop, close the two minimized windows on the taskbar. Already-running parts are not started twice.
cd /d "%~dp0"

netstat -ano | findstr /r /c:":8080 .*LISTENING" >nul || start "Career Radar backend" /min /d "%~dp0backend" cmd /k gradlew.bat bootRun
netstat -ano | findstr /r /c:":5173 .*LISTENING" >nul || start "Career Radar frontend" /min /d "%~dp0frontend" cmd /k npm run dev

rem open the browser as soon as the screen is served (a few seconds); the backend keeps starting behind it
for /l %%i in (1,1,60) do (
  netstat -ano | findstr /r /c:":5173 .*LISTENING" >nul && goto open
  timeout /t 1 /nobreak >nul
)
:open
start "" http://localhost:5173
