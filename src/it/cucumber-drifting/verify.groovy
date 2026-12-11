// Written by the first, failing build; builds 2 and 3 succeeded (invoker.properties).
def report = new File(basedir, 'target/keystoneqa-guards/report.md').text
[
    'features.tag-taxonomy',
    'features.kebab-case-paths',
    'steps.coverage',
    'gherkin.no-empty-feature',
    'architecture.no-thread-sleep'
].each {
    assert report =~ /\| `${java.util.regex.Pattern.quote(it)}` \| fail \| \*\*FAIL\*\*/ : "${it} did not fail"
}
assert report =~ /\| `architecture.no-standard-streams` \| fail \| \*\*PASS\*\*/
assert report =~ /\| `code.forbidden-apis` \| fail \| \*\*PASS\*\*/

// The SARIF log points every new violation at its file, relative to the project.
def sarif = new groovy.json.JsonSlurper().parse(new File(basedir, 'target/keystoneqa-guards/report.sarif'))
def results = sarif.runs[0].results
assert results.every { it.locations }
def uris = results.collect { it.locations[0].physicalLocation.artifactLocation.uri } as Set
assert uris.contains('src/test/resources/features/Checkout/PayOrder.feature')
assert uris.contains('src/test/java/com/example/steps/CheckoutSteps.java')

// The HTML report states the verdict and links violations to their files, relative to the report.
def html = new File(basedir, 'target/keystoneqa-guards/report.html').text
assert html.contains('<h1 id="verdict">5 of 39 checks fail</h1>')
assert html.contains('<details class="check s-fail" id="check-architecture.no-thread-sleep"')
assert html.contains('href="../../src/test/resources/features/Checkout/PayOrder.feature"')
assert html.contains('href="../../src/test/java/com/example/steps/CheckoutSteps.java"')

// build.log holds all three builds: only the first one ran the guards.
def log = new File(basedir, 'build.log').text
assert log.count('BUILD FAILURE') == 1 && log.count('BUILD SUCCESS') == 2
assert log.count('-- in eu.keystoneqa.guard.engine.KeystoneFeatureGuard') == 1
assert log.count('-- in eu.keystoneqa.guard.engine.KeystoneGherkinGuard') == 1
assert log.count('-- in com.example.OrderTest') == 3
