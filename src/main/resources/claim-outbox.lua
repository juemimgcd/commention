-- KEYS: reservation, outbox; ARGV: orderId, token, leaseSeconds
local due = redis.call('ZSCORE', KEYS[2], ARGV[1])
local now = tonumber(redis.call('TIME')[1])
if not due or tonumber(due) > now then return 0 end
local r = redis.call('HMGET', KEYS[1], 'id', 'status')
if r[1] ~= ARGV[1] or r[2] ~= 'RESERVED' then return -1 end
redis.call('HSET', KEYS[1], 'publishToken', ARGV[2])
redis.call('ZADD', KEYS[2], 'XX', now + tonumber(ARGV[3]), ARGV[1])
return 1