@echo off
rem LTM-2026 sandbox launcher cho Windows.
rem
rem Dung file nay khi PowerShell bao "running scripts is disabled on this system"
rem (ExecutionPolicy = Restricted). No goi run.ps1 voi -ExecutionPolicy Bypass
rem chi cho dung tien trinh nay, khong doi cai dat may.
rem
rem   run.cmd                           menu, mac dinh de thi random 60 phut
rem   run.cmd --mode=proto --proto=TCP
rem   run.cmd --mode=one --q=TB01SUMD --minutes=30
rem   run.cmd --list
rem   run.cmd --selftest

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0run.ps1" %*
exit /b %ERRORLEVEL%
