// build.log holds all four builds.
def log = new File(basedir, 'build.log').text
def builds = log.split(/(?m)^\[INFO\] BUILD (?:SUCCESS|FAILURE)/)
assert builds.size() == 5 && log.indexOf('BUILD FAILURE') < log.indexOf('BUILD SUCCESS')

// 1. The guard execution fails, so default-test never starts.
assert builds[0] =~ /surefire:\S+:test \(keystoneqa-guards\)/
assert builds[0].contains('<<< FAILURE! -- in eu.keystoneqa.guard.engine.KeystoneArchitectureGuard')
assert !builds[0].contains('(default-test)') : 'default-test ran although a guard failed'
assert !builds[0].contains('-- in com.example.OrderTest')

// 2 and 3. The guard execution comes first, then default-test runs the project's tests, without the guards.
builds[1..2].each { build ->
    assert build.indexOf('(keystoneqa-guards)') < build.indexOf('(default-test)')
    assert !build.contains('already been run for this configuration') : 'Surefire skipped default-test'
    assert !build.contains('-- in eu.keystoneqa.guard.engine.')
    assert build.count('-- in com.example.OrderTest') == 1
}

// 4. continue-on-failure: the guard still finds the violation, but is skipped instead of failed, so default-test runs.
assert builds[3].indexOf('(keystoneqa-guards)') < builds[3].indexOf('(default-test)')
assert builds[3] =~ /Failures: 0, Errors: 0, Skipped: [1-9]\d*.* -- in eu\.keystoneqa\.guard\.engine\.KeystoneArchitectureGuard/
assert builds[3].count('-- in com.example.OrderTest') == 1
assert new File(basedir, 'target/keystoneqa-guards/checks/architecture.no-thread-sleep.json').text.contains('"FAIL"')

// Guard results have their own directory; the project's test results stay where they were.
assert new File(basedir, 'target/surefire-reports/keystoneqa-guards/TEST-eu.keystoneqa.guard.engine.KeystoneArchitectureGuard.xml').isFile()
assert new File(basedir, 'target/surefire-reports/TEST-com.example.OrderTest.xml').isFile()
