def reports = new File(basedir, 'target/surefire-reports')
[
    KeystoneFeatureGuard: 8,
    KeystoneGherkinGuard: 8,
    KeystoneReferenceGuard: 8,
    KeystoneArchitectureGuard: 8,
    KeystoneCodeGuard: 7
].each { group, tests ->
    def xml = new File(reports, "TEST-eu.keystoneqa.guard.engine.${group}.xml")
    assert xml.isFile() : "${group} did not run"
    assert xml.text.contains("tests=\"${tests}\"") && xml.text.contains('failures="0"') : "${group} failed"
}

def report = new File(basedir, 'target/keystoneqa-guards/report.md').text
['steps.coverage', 'steps.no-unused', 'gherkin.single-when', 'references.resources-exist', 'code.naming'].each {
    assert report.contains("`${it}`")
}
assert !report.contains('**FAIL**')

// The project's own Cucumber scenarios ran too.
def cucumber = new File(reports, 'TEST-com.example.RunCucumberTest.xml')
assert cucumber.isFile() && cucumber.text.contains('tests="1"') && cucumber.text.contains('failures="0"')
