
@echo off
title BPN Android Project - GitHub Upload
color 0A



cd /d C:\PROjects2026\BPN2

rmdir /s /q add

git add -A

git commit -m "Initial BPN Android Studio project upload"

git branch -M main

git remote set-url origin https://github.com/Anayaali2019/BPN.git

git push -u origin main


cd /d C:\PROjects2026\BPN2

git config --global user.name "Anayaali2019"
git config --global user.email "anayaali2019@gmail.com"

dir /a add

set "PROJECT_DIR=C:\PROjects2026\BPN2"
set "REPO_URL=https://github.com/Anayaali2019/BPN.git"

echo ======================================
echo       BPN PROJECT GITHUB UPLOAD
echo ======================================

cd /d "%PROJECT_DIR%" || (
    echo ERROR: Project folder not found!
    pause
    exit /b 1
)

if not exist ".git" git init

(
echo .gradle/
echo **/build/
echo .idea/
echo local.properties
echo *.iml
) > .gitignore

git add -A

git commit -m "Upload BPN Android Studio project"

git branch -M main

git remote get-url origin >nul 2>&1
if errorlevel 1 (
    git remote add origin "%REPO_URL%"
) else (
    git remote set-url origin "%REPO_URL%"
)

git push -u origin main

if errorlevel 1 (
    echo.
    echo UPLOAD FAILED - CHECK AUTHENTICATION
) else (
    echo.
    echo SUCCESS! BPN PROJECT UPLOADED.
)

pause
