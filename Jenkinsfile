
pipeline {
    agent any

    environment {
        JWT_SECRET = credentials('jwt-secret')
    }

    stages {
        stage('Checkout') {
            steps {
                echo 'GitHub checkout successful'
            }
        }

        stage('Build') {
            steps {
                bat '''
                set "PATH=%PATH%;C:\\Windows\\System32\\WindowsPowerShell\\v1.0"
                mvnw.cmd -B clean compile
                '''
            }
        }

        stage('Test') {
            steps {
                bat '''
                set "PATH=%PATH%;C:\\Windows\\System32\\WindowsPowerShell\\v1.0"
                mvnw.cmd -B test
                '''
            }
        }

        stage('Package') {
            steps {
                bat '''
                set "PATH=%PATH%;C:\\Windows\\System32\\WindowsPowerShell\\v1.0"
                mvnw.cmd -B package
                '''
            }
        }
    }

    post {
        success {
            echo 'CloudSentinel Build Successful!'
        }
        failure {
            echo 'CloudSentinel Build Failed!'
        }
    }
}
