# 06 Code

Maven project `projectOopBookstore` (Java 25, Swing, MongoDB Atlas).

## Structure
- `model` - domain classes (Book, Order, Customer, ...).
- `controller` - services, sessions, validators and report providers.
- `view` - Swing windows and dialogs.

## Configure the database
1. Copy `config.properties.example` to `config.properties` (next to `pom.xml`).
2. Write your MongoDB Atlas address in `mongo.uri`.
3. Do not upload `config.properties` to GitHub (it is in `.gitignore`).

## Run
- NetBeans: open the project and run `Main`.
- Maven: `mvn compile` and run `ec.edu.espe.projectBookstore.view.Main`.
- Tests: `mvn test`.

## User manual
`docs/Manual_de_usuario-Librería_Gimnasio_Mental` (version 2.0).