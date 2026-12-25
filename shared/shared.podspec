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

  # Kuikly 默认从 mainBundle 按 common/icons/xxx.svg 路径加载共享资源
  s.resources = ['src/commonMain/assets/**/*']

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
