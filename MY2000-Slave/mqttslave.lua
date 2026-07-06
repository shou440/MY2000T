
utils = require("utils") 

DevScript = {
	device_no= 0,
	polling_index = 0,
    
}


function DevScript:init()

	print("on init:",device)
	
	if device ~= nil then 
		self.device_no = device.device_no
	else
		self.device_no = 0
	end
    
	print("onInit()",self.device_no)
end




--读取有功数据
function DevScript:onsetparam(paramNO,paramValue)

	print("paramNO",paramNO)
	print("\n")
	print("paramValue",paramValue)
	print("\n")
	
	gathercontainer:onParam(2,paramNO,paramValue)
	
	
end

