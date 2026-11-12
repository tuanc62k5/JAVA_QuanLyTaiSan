package model;

public class AdminMenu {
    private long adminMenuID;
    private String itemName;
    private int itemLevel;
    private int parentLevel;
    private int itemOrder;
    private int isActive;
    private String itemTarget;
    private String areaName;
    private String controllerName;
    private String actionName;
    private String icon;
    private String idName;

    public AdminMenu() {
    }

    public AdminMenu(long adminMenuID, String itemName, int itemLevel, int parentLevel, int itemOrder, 
    	int isActive, String itemTarget, String areaName, String controllerName, 
    		String actionName, String icon, String idName) {
        this.adminMenuID = adminMenuID;
        this.itemName = itemName;
        this.itemLevel = itemLevel;
        this.parentLevel = parentLevel;
        this.itemOrder = itemOrder;
        this.isActive = isActive;
        this.itemTarget = itemTarget;
        this.areaName = areaName;
        this.controllerName = controllerName;
        this.actionName = actionName;
        this.icon = icon;
        this.idName = idName;
    }

    public long getAdminMenuID() { return adminMenuID; }
    public void setAdminMenuID(long adminMenuID) { this.adminMenuID = adminMenuID; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public int getItemLevel() { return itemLevel; }
    public void setItemLevel(int itemLevel) { this.itemLevel = itemLevel; }

    public int getParentLevel() { return parentLevel; }
    public void setParentLevel(int parentLevel) { this.parentLevel = parentLevel; }

    public int getItemOrder() { return itemOrder; }
    public void setItemOrder(int itemOrder) { this.itemOrder = itemOrder; }

    public int getIsActive() { return isActive; }
    public void setIsActive(int isActive) { this.isActive = isActive; }

    public String getItemTarget() { return itemTarget; }
    public void setItemTarget(String itemTarget) { this.itemTarget = itemTarget; }

    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }

    public String getControllerName() { return controllerName; }
    public void setControllerName(String controllerName) { this.controllerName = controllerName; }

    public String getActionName() { return actionName; }
    public void setActionName(String actionName) { this.actionName = actionName; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public String getIdName() { return idName; }
    public void setIdName(String idName) { this.idName = idName; }
}