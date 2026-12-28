Pod::Spec.new do |s|
  s.name         = 'shared'
  s.version      = '1.0.0'
  s.summary      = 'KuiklyLoginDemo shared KMP framework (iOS)'
  s.homepage     = 'https://kuikly.tds.qq.com'
  s.license      = { :type => 'MIT' }
  s.author       = { 'KuiklyLoginDemo' => 'developer@example.com' }
  s.source       = { :path => '.' }
  s.static_framework = true
  s.ios.deployment_target = '15.0'

  # KMP embedAndSignPodAppleFrameworkForXcode 输出的 framework 路径
  s.vendored_frameworks = 'build/cocoapods/framework/shared.framework'

  # 资源由 iosApp/project.yml 的 KuiklyLoginDemo/Resources folder reference 统一拷贝
  # （含 svg 与 iOS 侧 SVG->PNG 所需的 png）；此处不可重复声明，否则触发
  # Xcode "Multiple commands produce ... .svg" 错误

  s.script_phases = [
    {
      :name => 'Build shared framework',
      :execution_position => :before_compile,
      :shell_path => '/bin/sh',
      :script => <<-SCRIPT
        cd "$PODS_TARGET_SRCROOT/.."
        ./gradlew :shared:embedAndSignPodAppleFrameworkForXcode
      SCRIPT
    }
  ]
end
