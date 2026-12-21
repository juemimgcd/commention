-- KEYS: reservation, outbox; ARGV: orderId, token, ack(1/0), retryDelaySeconds
local r = redis.call('HMGET', KEYS[1], 'id', 'status', 'publishToken')
if r[1] ~= ARGV[1] or r[2] ~= 'RESERVED' or r[3] ~= ARGV[2] then return 0 end
if not redis.call('ZSCORE', KEYS[2], ARGV[1]) then return 0 end
if ARGV[3] == '1' then
    redis.call('ZREM', KEYS[2], ARGV[1])
else
    local now = tonumber(redis.call('TIME')[1])
    redis.call('ZADD', KEYS[2], 'XX', now + tonumber(ARGV[4]), ARGV[1])
end
redis.call('HDEL', KEYS[1], 'publishToken')
return 1