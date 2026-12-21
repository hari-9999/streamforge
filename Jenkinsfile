// Declarative pipeline mirroring .github/workflows/ci.yml.
// The agent needs Docker, and kustomize + kubeconform + conftest on the PATH for the validation stage.
pipeline {
    agent any

    options {
        timestamps()
        timeout(time: 40, unit: 'MINUTES')
        disableConcurrentBuilds()
    }

    stages {
        stage('Build and test') {
            agent {
                docker {
                    image 'maven:3.9-eclipse-temurin-21'
                    args '-v $HOME/.m2:/root/.m2'
                }
            }
            steps {
                sh 'mvn -B -ntp verify'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: '**/target/surefire-reports/*.xml'
                }
            }
        }

        stage('Validate deployment files') {
            steps {
                sh 'bash deploy/scripts/validate.sh'
            }
        }

        stage('Build images') {
            steps {
                script {
                    def services = ['api-gateway', 'catalog-service', 'playback-service', 'graphql-service', 'assistant-service']
                    services.each { svc ->
                        sh "docker build --target ${svc} -t ghcr.io/hari-9999/streamforge-${svc}:${env.BUILD_NUMBER} ."
                    }
                }
            }
        }
    }
}
