using MashupDotnet.Data;
using Microsoft.EntityFrameworkCore;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddControllersWithViews();
builder.Services.AddDistributedMemoryCache();
builder.Services.AddSession(options =>
{
    options.Cookie.Name = ".EurekaBank.Session";
    options.Cookie.HttpOnly = true;
    options.Cookie.IsEssential = true;
    options.IdleTimeout = TimeSpan.FromMinutes(30);
});
builder.Services.AddHttpClient<MashupDotnet.Services.ConversionService>(client => client.Timeout = TimeSpan.FromSeconds(12));
builder.Services.AddSingleton<DbConnectionFactory>();
builder.Services.AddDbContext<BankDbContext>((services, options) =>
    options.UseSqlServer(services.GetRequiredService<DbConnectionFactory>().CreateConnectionString()));
builder.Services.AddScoped<MashupDotnet.Repositories.BankRepository>();
builder.Services.AddScoped<MashupDotnet.Repositories.QrRepository>();
builder.Services.AddScoped<MashupDotnet.Repositories.AgencyRepository>();
builder.Services.AddScoped<MashupDotnet.Services.AuthenticationService>();

var app = builder.Build();

// Configure the HTTP request pipeline.
if (!app.Environment.IsDevelopment())
{
    app.UseExceptionHandler("/Home/Error");
    // The default HSTS value is 30 days. You may want to change this for production scenarios, see https://aka.ms/aspnetcore-hsts.
    app.UseHsts();
}

// La app móvil llama por HTTP (http://10.0.2.2:5288 en el emulador): no redirigir /api a HTTPS.
app.UseWhen(context => !context.Request.Path.StartsWithSegments("/api"), branch => branch.UseHttpsRedirection());
app.UseStaticFiles();
app.UseRouting();
app.UseSession();
app.UseAuthorization();

app.MapControllerRoute(
    name: "default",
    pattern: "{controller=Bank}/{action=Index}/{id?}");


app.Run();
