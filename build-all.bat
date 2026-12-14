@echo off
for %%v in (1.21.11 26.1.2 26.2 26.3 26.4) do call gradle build -Pmc=%%v || exit /b 1
