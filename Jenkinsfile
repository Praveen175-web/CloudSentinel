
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
                mvnw.cmd -B clean compile
                '''
            }
        }

        stage('Test') {
            steps {
                bat '''
                mvnw.cmd -B test
                '''
            }
        }

        stage('Package') {
            steps {
                bat '''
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
