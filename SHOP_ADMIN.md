# BlixCornSMP

## Shop Admin

Requires `blixcorn.shop.admin`, `blixcorn.admin`, or operator status.

```text
/shopadmin list
/shopadmin add <MATERIAL> <buy> <sell> [amount] [category] [name]
/shopadmin remove <MATERIAL>
/shopadmin setprice <MATERIAL> <buy> <sell>
/shopadmin setamount <MATERIAL> <amount>
/shopadmin setname <MATERIAL> <name>
/shopadmin enablebuy
/shopadmin disablebuy
/shopadmin enablesell
/shopadmin disablesell
/shopadmin reload
```

Changes are written to `plugins/BlixCornSMP/config.yml` and take effect immediately. Material names use Bukkit enum names such as `DIAMOND`, `OAK_LOG`, or `GOLDEN_APPLE`.
