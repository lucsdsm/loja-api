@echo off
cd /d "%~dp0"
if not exist "target\loja-api-0.0.1-SNAPSHOT.jar" (
    echo JAR nao encontrado. Gere o arquivo com: mvnw.cmd clean package
    pause
    exit /b 1
)
echo Iniciando a API. Mantenha esta janela aberta.
java -jar "target\loja-api-0.0.1-SNAPSHOT.jar"
echo.
echo A API foi encerrada. Se ocorreu um erro, leia a mensagem acima.
pause
