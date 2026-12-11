// Only the guards on compiled code run: an API-only project has no feature, Gherkin or reference checks, not even
// skipped ones.
def reports = new File(basedir, 'target/surefire-reports')
[KeystoneArchitectureGuard: 8, KeystoneCodeGuard: 7].each { group, tests ->
    def xml = new File(reports, "TEST-eu.keystoneqa.guard.engine.${group}.xml")
    assert xml.isFile() : "${group} did not run"
    assert xml.text.contains("tests=\"${tests}\"") && xml.text.contains('failures="0"')
}
['KeystoneFeatureGuard', 'KeystoneGherkinGuard', 'KeystoneReferenceGuard'].each {
    assert !new File(reports, "TEST-eu.keystoneqa.guard.engine.${it}.xml").exists() : "${it} ran"
}
assert new File(basedir, 'target/keystoneqa-guards/report.md').isFile()
assert new File(basedir, 'target/keystoneqa-guards/report.html').text.contains('<h1 id="verdict">All 15 checks pass</h1>')

def log = new File(basedir, 'build.log').text
['io.cucumber', 'org.assertj', 'archunit-junit5', 'logback'].each {
    assert !log.contains(it) : "keystoneqa-guard leaks ${it} onto the consumer classpath"
}
assert log.contains('com.tngtech.archunit:archunit:jar')
