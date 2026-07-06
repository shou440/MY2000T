
utils = require("utils") 

DevScript = {
	device_no= 0,
	polling_index = 0,
    
}

DevScript.DevTable=
{
	
	{dev=3,caption=0.215,percent=0.5},
	{dev=5,caption=0.215,percent=0.5},
	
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

	print("trans",paramNO)
	print("\n")
	print("transValue",paramValue)
	print("\n")
	
	for j=1,#self.DevTable do
		local fValue = paramValue*self.DevTable[j].percent
		fValue = 10000
		gathercontainer:onParam(self.DevTable[j].dev,paramNO,fValue)
		print("dev"..self.DevTable[j].dev..",paramValue"..fValue.."\n")
	end
	
end

