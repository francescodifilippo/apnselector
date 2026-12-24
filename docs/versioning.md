# Release versioning

Change versionName only when preparing an official release. Identify development builds by CI run number and commit SHA. Increment versionCode for installable updates as needed. GitHub release tag, APK and Google Play AAB must use the same versionName, versionCode and source commit. Publish the artifacts from the same verified CI run. The next official release after v1.5 is v1.6; intermediate development labels are not releases.
