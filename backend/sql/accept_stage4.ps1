$ErrorActionPreference = "Stop"
$base = "http://localhost:8080"
$login = Invoke-RestMethod -Uri "$base/api/auth/login" -Method Post -ContentType "application/json; charset=utf-8" -Body '{"student_number":"student001","password":"123456"}'
$tok = $login.data.token
$h = @{ Authorization = "Bearer $tok" }

# createSet unit=1 (unit_id in questions is NULL -> expect fallback=true)
$sets = Invoke-RestMethod -Uri "$base/api/quiz/sets" -Method Post -Headers $h -ContentType "application/json; charset=utf-8" -Body '{"unit_id":1,"question_count":5}'
$set = $sets.data
Write-Host "CREATE_SET id=$($set.id) unit_id=$($set.unit_id) total=$($set.total) fallback=$($set.fallback) answered=$($set.answered)"
$set.questions | Select-Object -First 1 | ConvertTo-Json -Depth 5
$SID = $set.id
# answer them all correctly-ish (pick first option raw from snapshot's first correct? we just submit 'A' for all; objective compare will tell)
$i=0
foreach($it in $set.questions){
    $i++
    $body = "{`"session_item_id`":$($it.session_item_id),`"user_answer`":`"A`",`"request_id`":`"qz-$SID-$i`",`"duration_ms`":800}"
    $r = Invoke-RestMethod -Uri "$base/api/quiz/sets/$SID/answers" -Method Post -Headers $h -ContentType "application/json; charset=utf-8" -Body $body
    Write-Host "  Q$i ans A -> code=$($r.code) is_correct=$($r.data.is_correct) correct=$($r.data.correct_answer)"
}
# submit
$sub = Invoke-RestMethod -Uri "$base/api/quiz/sets/$SID/submit" -Method Post -Headers $h -ContentType "application/json" -Body '{}'
Write-Host "SUBMIT: $($sub.data | ConvertTo-Json -Compress)"
Write-Host "SESSION_ID=$SID"