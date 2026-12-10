
pipeline {
    agent any

    environment {
        JAVA_HOME = 'C:\\Program Files\\Java\\jdk-26.0.1'
        MAVEN_HOME = 'C:\\Users\\prave\\Apache\\apache-maven-3.9.11'


        PATH = "C:\\Users\\prave\\Apache\\apache-maven-3.9.11\\bin;C:\\Program Files\\Java\\jdk-26.0.1\\bin;C:\\Program Files\\Docker\\Docker\\resources\\bin;${env.PATH}"

    }

    options {
        timestamps()
    }

    stages {

        stage('GitHub Checkout') {
            steps {
                echo 'Checking out CloudSentinel source code'
                checkout scm
            }
        }

        stage('Verify Tools') {
            steps {
                echo 'Checking Java version'
                bat 'java -version'

                echo 'Checking Maven version'
                bat 'mvn -version'
            }
        }

        stage('Compile') {
            steps {
                echo 'Compiling CloudSentinel'
                bat 'mvn clean compile'
            }
        }

        stage('Test') {
            steps {
                echo 'Running CloudSentinel tests'

                withCredentials([
                    string(
                        credentialsId: 'jwt-secret',
                        variable: 'JWT_SECRET'
                    )
                ]) {
                    bat 'mvn test'
                }
            }

            post {
                always {
                    junit(
                        testResults: 'target/surefire-reports/*.xml',
                        allowEmptyResults: true
                    )
                }
            }
        }

        stage('Package') {
            steps {
                echo 'Packaging CloudSentinel JAR'

                withCredentials([
                    string(
                        credentialsId: 'jwt-secret',
                        variable: 'JWT_SECRET'
                    )
                ]) {
                    bat 'mvn package'
                }

                archiveArtifacts(
                    artifacts: 'target/*.jar',
                    fingerprint: true
                )
            }
        }

        stage('Docker Build') {
            steps {
                echo 'Checking Docker connection'

                bat 'docker version'

                echo 'Building CloudSentinel Docker image'

                bat 'docker build -t cloudsentinel:latest .'

                echo 'CloudSentinel Docker image build completed'
            }
        }
    }

    post {
        success {
            echo 'CloudSentinel CI/CD Pipeline Completed Successfully!'
        }

        failure {
            echo 'CloudSentinel CI/CD Pipeline Failed. Check Console Output.'
        }

        always {
            echo 'Jenkins Pipeline Execution Finished'
        }
    }
}
