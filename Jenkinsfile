// TP Jenkins 1 à 6 · Réservation de matériel. Les paramètres activent les TP 4 et 5.
def verifierSousJdk(String jdk) {
    // Chaque node reçoit son propre workspace ; le commit est figé par le stage Checkout.
    node {
        checkout scm
        sh "git checkout -q ${env.COMMIT}"
        docker.image("maven:3.9.11-eclipse-temurin-${jdk}").inside('-u 0:0') {
            sh 'java -version && mvn -version'
            try {
                sh "mvn -B -ntp -Dmaven.repo.local=/var/jenkins_home/m2-jdk${jdk} -Dsurefire.reportNameSuffix=jdk${jdk} clean verify"
            } finally {
                junit testResults: 'target/surefire-reports/TEST-*.xml', allowEmptyResults: true
            }
        }
    }
}

pipeline {
    agent any

    options {
        skipDefaultCheckout()
        timestamps()
    }

    parameters {
        string(name: 'SEUIL_LIGNES', defaultValue: '30', description: 'TP 2 : couverture de lignes minimale, en %')
        booleanParam(name: 'SONAR', defaultValue: false, description: 'TP 4 : analyse SonarQube et Quality Gate')
        choice(name: 'DEUX_JDK', choices: ['non', 'sequentiel', 'parallele'], description: 'TP 5 : JDK 17 et 21')
        string(name: 'PORT_LIVRAISON', defaultValue: '18080', description: 'TP 6 : port local attribué')
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    env.COMMIT = sh(script: 'git rev-parse HEAD', returnStdout: true).trim()
                    currentBuild.description = env.COMMIT.take(12)
                }
                echo "Job ${env.JOB_NAME}, build ${env.BUILD_NUMBER}, commit ${env.COMMIT}"
            }
        }

        stage('Vérification Maven') {
            steps {
                sh 'mvn -B -ntp clean verify'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/TEST-*.xml', allowEmptyResults: true
                }
            }
        }

        stage('Couverture') {
            steps {
                sh 'test -s target/site/jacoco/jacoco.xml && ls -l target/site/jacoco/jacoco.xml'
                recordCoverage(tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']],
                    qualityGates: [[threshold: params.SEUIL_LIGNES.toDouble(), metric: 'LINE',
                                    baseline: 'PROJECT', criticality: 'FAILURE']])
                script {
                    if (currentBuild.currentResult == 'FAILURE') {
                        error "Couverture de lignes sous le seuil de ${params.SEUIL_LIGNES} %"
                    }
                }
            }
        }

        stage('Deux JDK') {
            when { expression { params.DEUX_JDK == 'sequentiel' || params.DEUX_JDK == 'parallele' } }
            steps {
                script {
                    env.DEBUT_S = sh(script: 'date +%s', returnStdout: true).trim()
                    if (params.DEUX_JDK == 'parallele') {
                        parallel('JDK 17': { verifierSousJdk('17') }, 'JDK 21': { verifierSousJdk('21') })
                    } else {
                        stage('JDK 17') { verifierSousJdk('17') }
                        stage('JDK 21') { verifierSousJdk('21') }
                    }
                    sh 'echo "Durée $DEUX_JDK : $(( $(date +%s) - DEBUT_S )) s"'
                }
            }
        }

        stage('Analyse SonarQube') {
            // L'édition Community n'analyse que la branche principale : les PR sont ignorées.
            when { expression { params.SONAR && !env.CHANGE_ID } }
            steps {
                withSonarQubeEnv('sonarqube') {
                    sh '''mvn -B -ntp org.sonarsource.scanner.maven:sonar-maven-plugin:5.7.0.6970:sonar \
                        -Dsonar.projectKey=reservations -Dsonar.projectName=reservations \
                        -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml'''
                }
            }
        }

        stage('Quality Gate') {
            when { expression { params.SONAR && !env.CHANGE_ID } }
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Livraison du JAR') {
            // Après les barrières : archive, empreinte et transfert.
            steps {
                archiveArtifacts artifacts: 'target/reservations-1.0.0.jar', fingerprint: true
                stash name: 'jar', includes: 'target/reservations-1.0.0.jar,ci/livrer.sh'
                script {
                    env.SHA256 = sh(script: 'sha256sum target/reservations-1.0.0.jar | cut -d" " -f1', returnStdout: true).trim()
                }
                echo "SHA-256 du JAR archivé : ${env.SHA256}"
            }
        }

        stage('Approbation') {
            // beforeInput : la branche est contrôlée avant de déranger l'approbateur.
            when {
                beforeInput true
                branch 'main'
            }
            options { timeout(time: 10, unit: 'MINUTES') }
            input {
                message 'Lancer le JAR validé ?'
                ok 'Promouvoir'
                submitterParameter 'APPROBATEUR'
            }
            steps {
                echo "Approuvé par ${APPROBATEUR}"
            }
        }

        stage('Lancement local') {
            when { branch 'main' }
            steps {
                dir('livraison') {
                    deleteDir()
                    unstash 'jar'
                    sh 'sh ci/livrer.sh target/reservations-1.0.0.jar "$SHA256" "$PORT_LIVRAISON"'
                }
            }
        }
    }
}
