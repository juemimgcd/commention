-- KEYS: one zset; ARGV: orderId, delaySeconds
-- 只推迟仍存在且已到期的记录，不覆盖别的任务已经领取的租约。
local due = redis.call('ZSCORE', KEYS[1], ARGV[1])
local now = tonumber(redis.call('TIME')[1])
if not due or tonumber(due) > now then return 0 end
redis.call('ZADD', KEYS[1], 'XX', now + tonumber(ARGV[2]), ARGV[1])
return 1