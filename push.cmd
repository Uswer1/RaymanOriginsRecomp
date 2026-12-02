@echo off
setlocal EnableDelayedExpansion
rem ============================================================================
rem  Publishes this fork to GitHub: pushes main and the adaptation branch to your
rem  fork of XDanfr/RaymanOriginsRecomp.
rem
rem  First: open https://github.com/XDanfr/RaymanOriginsRecomp and press "Fork"
rem  (keep the repository name).
rem
rem  Usage:  push.cmd [github-username]
rem ============================================================================
set "REPO=%~dp0"
set "UPSTREAM=XDanfr/RaymanOriginsRecomp"
set "REPO_NAME=RaymanOriginsRecomp"
set "BASE=c1bf7b9"
set "BRANCH=second-dump-and-mali"

set "GH_USER=%~1"
if "%GH_USER%"=="" set /p GH_USER=GitHub username: 
if "%GH_USER%"=="" echo No username given.& exit /b 1

cd /d "%REPO%" || (echo Cannot find %REPO%& exit /b 1)
git rev-parse --is-inside-work-tree >nul 2>&1 || (echo Not a git repository& exit /b 1)

echo.
echo === Commits that will be published (on top of upstream main) ===
git log --oneline %BASE%..HEAD
echo.
echo Target  : https://github.com/%GH_USER%/%REPO_NAME%
echo Branches: main and %BRANCH%
echo.
set /p CONFIRM=Continue? [y/N]: 
if /i not "%CONFIRM%"=="y" (echo Cancelled.& exit /b 0)

echo.
echo === Pushing main ===
git push https://github.com/%GH_USER%/%REPO_NAME%.git main || (echo Push failed: is the fork created, and are you signed in?& exit /b 1)
echo.
echo === Pushing %BRANCH% ===
git push https://github.com/%GH_USER%/%REPO_NAME%.git %BRANCH% || (echo Push failed.& exit /b 1)

echo.
echo Done. Open a pull request here:
echo   https://github.com/%UPSTREAM%/compare/main...%GH_USER%:%BRANCH%?expand=1
echo Paste docs\PR-DESCRIPTION.md as its description.
endlocal
