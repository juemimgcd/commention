-- KEYS: stock, window, ready; ARGV: initial stock, begin, end
local function typeIs(key, expected)
	local t = redis.call('TYPE', key).ok
	return t == 'none' or t == expected
end
if not typeIs(KEYS[1], 'string') or not typeIs(KEYS[2], 'hash')
or not typeIs(KEYS[3], 'string') then return -1 end
local stock = tonumber(ARGV[1])
local beginTime = tonumber(ARGV[2])
local endTime = tonumber(ARGV[3])
if not stock or stock < 0 or stock > 2147483647 or stock ~= math.floor(stock)
or not beginTime or not endTime or beginTime >= endTime then return -1 end
local state = redis.call('GET', KEYS[3])
if state == 'PREPARED' then
	local w = redis.call('HMGET', KEYS[2], 'begin', 'end')
	if redis.call('GET', KEYS[1]) == ARGV[1]
	and w[1] == ARGV[2] and w[2] == ARGV[3] then return 2 end
	return -1
end
-- READY 或无标记但已有数据：不能当作新活动重建。
if state or redis.call('EXISTS', KEYS[1], KEYS[2]) ~= 0 then return -1 end
redis.call('SET', KEYS[1], ARGV[1])
redis.call('HSET', KEYS[2], 'begin', ARGV[2], 'end', ARGV[3])
redis.call('SET', KEYS[3], 'PREPARED')
return 1