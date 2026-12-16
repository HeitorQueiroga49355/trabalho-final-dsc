# ---------- Etapa 1: build (compila e gera o .jar; o MapStruct gera os mappers aqui) ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q clean package -DskipTests

# ---------- Etapa 2: runtime (imagem enxuta, só com a JRE e o .jar) ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
# Locale pt-BR: mensagens do Bean Validation em português ("não deve estar em branco")
ENTRYPOINT ["java", "-Duser.language=pt", "-Duser.country=BR", "-jar", "app.jar"]
