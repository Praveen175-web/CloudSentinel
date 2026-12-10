
pipeline {
    agent any

    environment {
        JAVA_HOME = 'C:\\Program Files\\Java\\jdk-26.0.1'
        MAVEN_HOME = 'C:\\Users\\prave\\Apache\\apache-maven-3.9.11'
        PATH = "C:\\Users\\prave\\Apache\\apache-maven-3.9.11\\bin;C:\\Program Files\\Java\\jdk-26.0.1\\bin;${env.PATH}"
    }

    stages {

        stage('Verify Tools') {
            steps {
                bat 'java -version'
                bat 'mvn -version'
            }
        }

        stage('Build') {
            steps {
                bat 'mvn clean compile'
            }
        }

        stage('Test') {
            steps {
                bat 'mvn test'
            }
        }

        stage('Package') {
            steps {
                bat 'mvn package'
            }
        }
    }
}
