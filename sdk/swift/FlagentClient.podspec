Pod::Spec.new do |s|
  s.name = 'FlagentClient'
  s.ios.deployment_target = '11.0'
  s.osx.deployment_target = '10.13'
  s.tvos.deployment_target = '11.0'
  s.watchos.deployment_target = '4.0'
  s.version = '0.5.0'
  s.source = { :git => 'https://github.com/MaxLuxs/Flagent.git', :tag => "v#{s.version}" }
  s.authors = { 'Flagent' => 'https://github.com/MaxLuxs/Flagent' }
  s.license = { :type => 'Apache-2.0' }
  s.homepage = 'https://github.com/MaxLuxs/Flagent'
  s.summary = 'FlagentClient Swift SDK'
  # Paths are relative to this podspec in sdk/swift/.
  s.source_files = 'Sources/FlagentClient/**/*.swift'
  s.dependency 'AnyCodable-FlightSchool', '~> 0.6'
end
