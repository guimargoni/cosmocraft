param(
    [Parameter(Mandatory=$true)]
    [ValidateSet('hold','turn','click','ui_key','screenshot','snapshot','release')][string]$Action,
    [ValidateRange(1,100)][int]$Ticks=1,
    [string[]]$Keys=@(),
    [ValidateRange(-20,20)][double]$YawPerTick=0,
    [ValidateRange(-20,20)][double]$PitchPerTick=0,
    [double]$X=0,[double]$Y=0,[ValidateRange(0,1)][int]$Button=0,
    [string]$Key='escape',[string]$Name='snapshot',
    [switch]$Full
)
$ErrorActionPreference='Stop'
$bridgeRepo=(Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$bridgeDir=Join-Path $bridgeRepo 'run/playtest-prototype-20261203/playtest-bridge'
$bridgeStatePath=Join-Path $bridgeDir 'state.json'
$bridgeState=Get-Content -Raw -LiteralPath $bridgeStatePath | ConvertFrom-Json
if($bridgeState.busy -and $Action -ne 'release') { throw 'A previous input is still running.' }
$bridgeId=[long]$bridgeState.lastId+1
$bridgeCommand=@{session=$bridgeState.session;id=$bridgeId;action=$Action;ticks=$Ticks;keys=@($Keys);yawPerTick=$YawPerTick;pitchPerTick=$PitchPerTick;x=$X;y=$Y;button=$Button;key=$Key;name=$Name}
$bridgeTemp=Join-Path $bridgeDir 'command.tmp'
[System.IO.File]::WriteAllText($bridgeTemp,($bridgeCommand | ConvertTo-Json -Compress))
Move-Item -LiteralPath $bridgeTemp -Destination (Join-Path $bridgeDir 'command.json') -Force
$bridgeDeadline=[DateTime]::UtcNow.AddSeconds(12)
do {
    Start-Sleep -Milliseconds 200
    $bridgeState=Get-Content -Raw -LiteralPath $bridgeStatePath | ConvertFrom-Json
    if($bridgeState.session -ne $bridgeCommand.session) {throw 'Client session changed.'}
    if($bridgeState.lastId -eq $bridgeId -and -not $bridgeState.busy) {
        $bridgeFailure=Get-Content -LiteralPath (Join-Path $bridgeDir 'events.jsonl') -Tail 40 | ConvertFrom-Json | Where-Object { $_.event -eq 'rejected' -and $_.data.id -eq $bridgeId }
        if($bridgeFailure) {throw $bridgeFailure.data.error}
        if($Full) {$bridgeState | ConvertTo-Json -Depth 8 -Compress}
        else {$bridgeState | Select-Object tick,lastId,busy,screen,x,y,z,yaw,pitch,health,maxHealth,cosmo,stamina,level,xp,armor,equipped,quest,objective,marker,crosshairEntity,cooldowns,widgets | ConvertTo-Json -Depth 6 -Compress}
        return
    }
} while([DateTime]::UtcNow -lt $bridgeDeadline)
throw 'No completion observed in 12 seconds; inspect the client and state file.'
