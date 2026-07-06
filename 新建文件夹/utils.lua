
local common = {}

function common:getWord(buffer, pos,bigEnd)

	
	if buffer == nil or #buffer < pos+2 then
	
		return nil
		
	end
	
	
	
    local high = string.byte(buffer, pos)
    local low  = string.byte(buffer,pos+1)
	local value = 0
	
	
	if bigEnd == true then
	
		value =  bit32.lshift(high, 8) + low
		
	else
	
		value =  bit32.lshift(low, 8) + high
		
	end
	
	return value

	 
end

-- 将字节数组中的4个字节转换为32位单精度浮点数（IEEE 754）
-- @param data   : 字符串，原始字节数据
-- @param pos    : 起始位置 (1-based，默认1)
-- @param endian : "big" 或 "little"，默认 "big"
-- @return       : 浮点数，若字节不足返回 nil
function common:getFloat(buffer, pos,bigEnd)

	 
   pos = pos or 1
    endian = endian or "big"
    
    -- 1. 检查长度
    if #data < pos + 3 then
        return nil
    end
    
    -- 2. 读取4个字节
    local b1 = string.byte(data, pos)
    local b2 = string.byte(data, pos + 1)
    local b3 = string.byte(data, pos + 2)
    local b4 = string.byte(data, pos + 3)
    
    -- 3. 根据字节序组合成32位整数（使用 bit32）
    local intValue
    if endian == "little" then
        intValue = bit32.bor(
            bit32.lshift(b4, 24),
            bit32.lshift(b3, 16),
            bit32.lshift(b2, 8),
            b1
        )
    else -- big endian
        intValue = bit32.bor(
            bit32.lshift(b1, 24),
            bit32.lshift(b2, 16),
            bit32.lshift(b3, 8),
            b4
        )
    end
    
    -- 4. 提取符号、指数、尾数
    local sign = bit32.rshift(intValue, 31)                     -- 符号位 (0正1负)
    local exponent = bit32.band(bit32.rshift(intValue, 23), 0xFF)
    local mantissa = bit32.band(intValue, 0x7FFFFF)            -- 低23位
    
    -- 5. 计算浮点数值
    local result
    if exponent == 0 then
        -- 次正规数或零
        if mantissa == 0 then
            result = 0.0
        else
            result = mantissa * 2.0 ^ (-126 - 23)  -- 2^-149 的精确表示
        end
    elseif exponent == 255 then
        -- 无穷大或 NaN
        if mantissa == 0 then
            result = (sign == 0) and math.huge or -math.huge
        else
            result = 0.0 / 0.0   -- NaN
        end
    else
        -- 正规数
        result = (1.0 + mantissa / 2.0^23) * 2.0 ^ (exponent - 127)
    end
    
    if sign == 1 then
        result = -result
    end
    return result
	 
end

function common:getInt32(data, pos, wordReserve,byteReserve)
    -- 检查是否有足够的字节
    if #data < pos + 3 then
        return nil, "insufficient bytes"
    end
    
    -- 提取4个字节的数值 (0-255)
    local b1 = 0
    local b2 = 0
    local b3 = 0
    local b4 = 0
	
	if wordReserve then      --字高低取反
		
		if byteReserve then            --字节高低取反
			--print("aaaaa\n")
	       b1 = string.byte(data, pos)
           b2 = string.byte(data, pos + 1)
           b3 = string.byte(data, pos + 2)
           b4 = string.byte(data, pos + 3)
	
		else
			--print("bbbbb\n")
		   b2 = string.byte(data, pos)
           b1 = string.byte(data, pos + 1)
           b4 = string.byte(data, pos + 2)
           b3 = string.byte(data, pos + 3)
		   
		end
	
	else                   --字高低不取反
	
		if byteReserve then            --字节高低取反
			--print("ccccc\n")
	       b3 = string.byte(data, pos)
           b4 = string.byte(data, pos + 1)
           b1 = string.byte(data, pos + 2)
           b2 = string.byte(data, pos + 3)
	
		else
			--print("ddddddd\n")
		   b4 = string.byte(data, pos)
           b3 = string.byte(data, pos + 1)
           b2 = string.byte(data, pos + 2)
           b1 = string.byte(data, pos + 3)
		   
		end
	
	end
	
	local i32 = 0
    
    -- 根据字节序组合成整数
    i32 =  ((b4 * 256 + b3) * 256 + b2) * 256 + b1
	
	local INT32_MAX = 2147483647
    if i32 > INT32_MAX then
        return i32 - 4294967296  -- 2^32
    else
        return i32
    end
end

function common:getDWord(data, pos, endian)

    -- 检查是否有足够的字节
    if #data < pos + 3 then
        return nil, "insufficient bytes"
    end
    
    -- 提取4个字节的数值 (0-255)
    local b1 = string.byte(data, pos)
    local b2 = string.byte(data, pos + 1)
    local b3 = string.byte(data, pos + 2)
    local b4 = string.byte(data, pos + 3)
    
    -- 根据字节序组合成整数
    if endian == "little" then
        -- 小端：最低位在前
        return ((b4 * 256 + b3) * 256 + b2) * 256 + b1
    else  -- 默认大端
        -- 大端：最高位在前
        return ((b1 * 256 + b2) * 256 + b3) * 256 + b4
    end
end

return common

