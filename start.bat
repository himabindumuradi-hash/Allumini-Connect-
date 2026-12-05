@echo off
set JAVA_HOME=C:\Users\akshi\AppData\Local\Temp\opencode\jdk21\jdk-21.0.13.1+2
set DB_URL=jdbc:mysql://[::1]:3306/alumniconnect_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
cd C:\Users\akshi\OneDrive\Desktop\personal\projects\allumini connect pbl
java -jar target\alumniconnect.jar --spring.datasource.url=%DB_URL% --spring.datasource.username=root --spring.datasource.password=""