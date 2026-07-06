
utils = require("utils") 

DevScript = {
	device_no= 0,
	polling_index = 0,
    
}





--计算有功
function DevScript:caltick()

	
	
	
	local calValueP = yccontainer:getYCValue(2,1)
	
	calValueP = calValueP+yccontainer:getYCValue(5,1)
	calValueP = calValueP+yccontainer:getYCValue(6,1)
	calValueP = calValueP+yccontainer:getYCValue(7,1)
	calValueP = calValueP+yccontainer:getYCValue(8,1)
	calValueP = calValueP+yccontainer:getYCValue(9,1)
	calValueP = calValueP+yccontainer:getYCValue(10,1)
    calValueP = calValueP+yccontainer:getYCValue(11,1)
    calValueP = calValueP+yccontainer:getYCValue(12,1)
    calValueP = calValueP+yccontainer:getYCValue(13,1)
    calValueP = calValueP+yccontainer:getYCValue(14,1)
    calValueP = calValueP+yccontainer:getYCValue(15,1)
    calValueP = calValueP+yccontainer:getYCValue(16,1)
    calValueP = calValueP+yccontainer:getYCValue(17,1)
    calValueP = calValueP+yccontainer:getYCValue(18,1)
	
	calValueP = calValueP+yccontainer:getYCValue(19,1)
    calValueP = calValueP+yccontainer:getYCValue(20,1)
    calValueP = calValueP+yccontainer:getYCValue(21,1)
    calValueP = calValueP+yccontainer:getYCValue(22,1)
    calValueP = calValueP+yccontainer:getYCValue(23,1)
    calValueP = calValueP+yccontainer:getYCValue(24,1)
    calValueP = calValueP+yccontainer:getYCValue(25,1)
    calValueP = calValueP+yccontainer:getYCValue(26,1)
    calValueP = calValueP+yccontainer:getYCValue(27,1)
	calValueP = calValueP+yccontainer:getYCValue(28,1)
    calValueP = calValueP+yccontainer:getYCValue(29,1)
	
	yccontainer:setYCValue(3,1,calValueP)       --设置总加有功
	
	
	local calValueQ = yccontainer:getYCValue(2,2)
	
	calValueQ = calValueQ+yccontainer:getYCValue(5,2)
	calValueQ = calValueQ+yccontainer:getYCValue(6,2)
	calValueQ = calValueQ+yccontainer:getYCValue(7,2)
	calValueQ = calValueQ+yccontainer:getYCValue(8,2)
	calValueQ = calValueQ+yccontainer:getYCValue(9,2)
	calValueQ = calValueQ+yccontainer:getYCValue(10,2)
 	calValueP = calValueP+yccontainer:getYCValue(11,2)
    calValueP = calValueP+yccontainer:getYCValue(12,2)
    calValueP = calValueP+yccontainer:getYCValue(13,2)
    calValueP = calValueP+yccontainer:getYCValue(14,2)
    calValueP = calValueP+yccontainer:getYCValue(15,2)
    calValueP = calValueP+yccontainer:getYCValue(16,2)
    calValueP = calValueP+yccontainer:getYCValue(17,2)
    calValueP = calValueP+yccontainer:getYCValue(18,2)
	
	calValueQ = calValueQ+yccontainer:getYCValue(19,2)
	calValueQ = calValueQ+yccontainer:getYCValue(20,2)
	calValueQ = calValueQ+yccontainer:getYCValue(21,2)
 	calValueP = calValueP+yccontainer:getYCValue(22,2)
    calValueP = calValueP+yccontainer:getYCValue(23,2)
    calValueP = calValueP+yccontainer:getYCValue(24,2)
    calValueP = calValueP+yccontainer:getYCValue(25,2)
    calValueP = calValueP+yccontainer:getYCValue(26,2)
    calValueP = calValueP+yccontainer:getYCValue(27,2)
    calValueP = calValueP+yccontainer:getYCValue(28,2)
    calValueP = calValueP+yccontainer:getYCValue(29,2)



   yccontainer:setYCValue(3,2,calValueQ)       --设置总加无功
	
	
	print("cal total",calValueP,calValueQ)
	print("\n")
	
end

