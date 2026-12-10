local deadKey = KEYS[1]
local readyKey = KEYS[2]
local targetId = ARGV[1]

local deadJobs = redis.call("LRANGE", deadKey, 0, -1)

for _, deadJob in ipairs(deadJobs) do
    local pos = string.find(deadJob, "\t", 1, true)
    if pos ~= nil then
        goto continue
    end
    local currId = string.sub(deadJob, 1, pos - 1)

    if currId == targetId then
        if redis.call("LREM", deadKey, 1, deadJob) == 1 then
            redis.call("LPUSH", readyKey, deadJob)
            return 1
        end
    end
    ::continue::
end

return 0
