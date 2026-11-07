local lastFiredKey = KEYS[1]
local leaderKey = KEYS[2]

local id = ARGV[1]
local candidate = ARGV[2]
local ownerId = ARGV[3]

local currentOwner = redis.call("GET", leaderKey)

if currentOwner ~= ownerId then
    return 0
end

local key = lastFiredKey .. ":" .. id

local lastFiredTime = redis.call("GET", key)

if not lastFiredTime or candidate > lastFiredTime then
    redis.call("SET", key, candidate)
    return 1
end

return 0
