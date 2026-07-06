
utils = require("utils") 

DevScript = {
	device_no= 0,
	polling_index = 0,
    
}





--计算有功
function DevScript:caltick()

	
	
	--[[
	local calValueP = yccontainer:getYCValue(2,1)
	
	calValueP = calValueP+yccontainer:getYCValue(5,1)
	calValueP = calValueP+yccontainer:getYCValue(6,1)
	calValueP = calValueP+yccontainer:getYCValue(7,1)
	calValueP = calValueP+yccontainer:getYCValue(8,1)
	calValueP = calValueP+yccontainer:getYCValue(9,1)
	calValueP = calValueP+yccontainer:getYCValue(10,1)
	
	
	yccontainer:setYCValue(3,1,calValueP)       --设置总加有功
	
	
	local calValueQ = yccontainer:getYCValue(2,2)
	
	calValueQ = calValueQ+yccontainer:getYCValue(5,2)
	calValueQ = calValueQ+yccontainer:getYCValue(6,2)
	calValueQ = calValueQ+yccontainer:getYCValue(7,2)
	calValueQ = calValueQ+yccontainer:getYCValue(8,2)
	calValueQ = calValueQ+yccontainer:getYCValue(9,2)
	calValueQ = calValueQ+yccontainer:getYCValue(10,2)
	yccontainer:setYCValue(3,2,calValueQ)       --设置总加无功
	
	
	print("cal total",calValueP,calValueQ)
	print("\n")]]
	
end

