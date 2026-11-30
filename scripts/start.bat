@echo off
setlocal
pushd "%~dp0" || exit /b 1
chcp 65001 >nul
java -jar "$filename$" %*
set "status=%errorlevel%"
popd
exit /b %status%
