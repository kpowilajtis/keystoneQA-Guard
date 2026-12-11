// The checks that run Cucumber fail with a hint; the others need no Cucumber and pass.
def reports = new File(basedir, 'target/surefire-reports')
def features = new File(reports, 'TEST-eu.keystoneqa.guard.engine.KeystoneFeatureGuard.xml').text
assert features.contains('tests="8"') && features.contains('failures="2"')
assert features.contains('add the test dependency io.cucumber:cucumber-java')
def gherkin = new File(reports, 'TEST-eu.keystoneqa.guard.engine.KeystoneGherkinGuard.xml').text
assert gherkin.contains('tests="8"') && gherkin.contains('failures="0"')
assert !new File(basedir, 'build.log').text.contains('NoClassDefFoundError')
