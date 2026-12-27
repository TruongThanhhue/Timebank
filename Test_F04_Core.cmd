@echo off
setlocal
pushd "%~dp0"
if not exist "target\f04" mkdir "target\f04"
set "BASE=src\main\java\vn\edu\timebank"
set "S=%BASE%\scheduling"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d target\f04 ^
 "%BASE%\shared\domain\DomainException.java" "%BASE%\shared\domain\SkillCode.java" "%BASE%\shared\domain\WorkMode.java" ^
 "%BASE%\shared\domain\VisibleText.java" ^
 "%S%\domain\Availability.java" "%S%\domain\Booking.java" "%S%\domain\TimeRange.java" ^
 "%S%\application\port\in\SchedulingUseCase.java" "%S%\application\port\out\ScheduleStore.java" ^
 "%S%\application\port\out\ActiveMembers.java" "%S%\application\service\SchedulingService.java" ^
 "src\test\java\vn\edu\timebank\scheduling\SchedulingChecks.java"
if errorlevel 1 goto fail
java -cp target\f04 vn.edu.timebank.scheduling.SchedulingChecks
if errorlevel 1 goto fail
popd
pause
exit /b 0
:fail
echo Test failed. Check Java 21 on PATH.
popd
pause
exit /b 1
