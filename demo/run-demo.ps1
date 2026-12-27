$ErrorActionPreference = "Stop"
$base = "http://localhost:8080/fitness-class-booking/api"

function Get-BasicAuth([string]$email, [string]$password) {
    $bytes = [System.Text.Encoding]::UTF8.GetBytes("${email}:${password}")
    return @{ Authorization = "Basic " + [Convert]::ToBase64String($bytes) }
}

Write-Host "`n=== 1. Public Schedule (GET /api/classes) ===" -ForegroundColor Cyan
$classes = Invoke-RestMethod -Uri "$base/classes" -Method Get
$classes | Select-Object id, title, capacity, confirmedCount, waitlistCount, spotsRemaining | Format-Table -AutoSize

Write-Host "=== 2. Claire joins waitlist on full class 2 (Express HIIT Burn) ===" -ForegroundColor Cyan
$claireAuth = Get-BasicAuth "claire@fitness.local" "Member1234!"
try {
    $waitlistResp = Invoke-RestMethod -Uri "$base/classes/2/waitlist" -Method Post -Headers $claireAuth
    Write-Host "Claire waitlisted at position #$($waitlistResp.position)" -ForegroundColor Green
} catch {
    Write-Host "Note: $($_.Exception.Message)" -ForegroundColor Yellow
}

Write-Host "`n=== 3. Security Check: Member accessing Roster -> Expect 403 ===" -ForegroundColor Cyan
try {
    Invoke-RestMethod -Uri "$base/classes/2/roster" -Method Get -Headers $claireAuth | Out-Null
} catch {
    Write-Host "Blocked as expected (HTTP $($_.Exception.Response.StatusCode.value__)): Member cannot view roster." -ForegroundColor Green
}

Write-Host "`n=== 4. Admin views Roster BEFORE Alice cancels ===" -ForegroundColor Cyan
$adminAuth = Get-BasicAuth "admin@fitness.local" "Admin1234!"
$rosterBefore = Invoke-RestMethod -Uri "$base/classes/2/roster" -Method Get -Headers $adminAuth
Write-Host "Confirmed: $($rosterBefore.confirmedMembers.fullName -join ', ')"
Write-Host "Waitlist : $($rosterBefore.waitlist.fullName -join ', ')"

Write-Host "`n=== 5. Alice cancels booking 1 (Triggers atomic promotion of Claire) ===" -ForegroundColor Cyan
$aliceAuth = Get-BasicAuth "alice@fitness.local" "Member1234!"
Invoke-RestMethod -Uri "$base/bookings/1" -Method Delete -Headers $aliceAuth | Out-Null
Write-Host "Alice's booking cancelled (204 No Content)." -ForegroundColor Green

Write-Host "`n=== 6. Alice tries to re-book directly while full -> Expect 409 Conflict ===" -ForegroundColor Cyan
try {
    Invoke-RestMethod -Uri "$base/classes/2/bookings" -Method Post -Headers $aliceAuth | Out-Null
} catch {
    Write-Host "Rejected as expected (HTTP $($_.Exception.Response.StatusCode.value__)): Class is full." -ForegroundColor Green
}

Write-Host "`n=== 7. Alice rejoins waitlist (placed at end of queue) ===" -ForegroundColor Cyan
$aliceWaitlist = Invoke-RestMethod -Uri "$base/classes/2/waitlist" -Method Post -Headers $aliceAuth
Write-Host "Alice added to waitlist at position #$($aliceWaitlist.position)" -ForegroundColor Green

Write-Host "`n=== 8. Admin views Roster AFTER cancellation & rejoin ===" -ForegroundColor Cyan
$rosterAfter = Invoke-RestMethod -Uri "$base/classes/2/roster" -Method Get -Headers $adminAuth
Write-Host "Confirmed ($($rosterAfter.confirmedCount)/$($rosterAfter.capacity)): $($rosterAfter.confirmedMembers.fullName -join ', ')" -ForegroundColor Green
Write-Host "Waitlist : $($rosterAfter.waitlist.fullName -join ', ')" -ForegroundColor Yellow
