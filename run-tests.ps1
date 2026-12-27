& "C:\Program Files\Java\jdk-19\bin\javac.exe" -d out-test -sourcepath src tests/TimetableTestSuite.java
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

& "C:\Program Files\Java\jdk-19\bin\java.exe" -cp "out-test;src" TimetableTestSuite
