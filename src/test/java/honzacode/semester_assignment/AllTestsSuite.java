package honzacode.semester_assignment;

import org.junit.platform.suite.api.IncludeClassNamePatterns;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;
import org.junit.platform.suite.api.SuiteDisplayName;

@Suite
@SuiteDisplayName("Semester Assignment - All Tests Suite")
@SelectPackages("honzacode.semester_assignment")
@IncludeClassNamePatterns(".*Tests?$")
public class AllTestsSuite {
}
