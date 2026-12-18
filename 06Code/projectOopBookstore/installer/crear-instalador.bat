@echo off
rem Guardar en la carpeta installer\ del proyecto y ejecutar con doble clic
cd /d "%~dp0.."

if not exist config.properties (
    echo Falta config.properties junto al pom.xml
    goto :error
)

call mvn clean package -DskipTests
if errorlevel 1 goto :error

if exist installer\input rmdir /s /q installer\input
mkdir installer\input
copy target\projectOopBookstore-1.0-SNAPSHOT.jar installer\input\ >nul
copy config.properties installer\input\ >nul

jpackage --type exe ^
  --name BrainTrainingBookStore ^
  --app-version 1.0.0 ^
  --input installer\input ^
  --main-jar projectOopBookstore-1.0-SNAPSHOT.jar ^
  --main-class ec.edu.espe.projectBookstore.view.Main ^
  --icon installer\Img_LogoBackground.ico ^
  --add-modules java.se,jdk.naming.dns,jdk.localedata,jdk.unsupported ^
  --java-options "-Dbookstore.config=$APPDIR\config.properties" ^
  --java-options "--enable-preview" ^
  --win-menu --win-shortcut --win-dir-chooser ^
  --dest installer\output
if errorlevel 1 goto :error

echo Instalador creado en installer\output
pause
exit /b 0

:error
echo No se pudo crear el instalador. Revisa el mensaje de arriba.
pause
exit /b 1
