pipeline {
  agent any
  tools { jdk 'JDK21' }
  options {
    timestamps()
    timeout(time: 30, unit: 'MINUTES')
  }

  stages {
    stage('Checkout') {
      steps { checkout scm }
    }
    stage('Build') {
      steps { sh './mvnw -B clean compile' }
    }
    stage('Tests') {
      steps { sh './mvnw -B test' }
      post { always { junit 'target/surefire-reports/*.xml' } }
    }
    stage('Couverture JaCoCo') {
      steps {
        sh './mvnw -B verify'
        jacoco execPattern: 'target/jacoco.exec',
               classPattern: 'target/classes',
               sourcePattern: 'src/main/java'
      }
    }
    stage('Packaging') {
      steps {
        archiveArtifacts artifacts: 'target/*.war', fingerprint: true
      }
    }
  }
}
