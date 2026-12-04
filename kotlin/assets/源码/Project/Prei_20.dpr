program Prei_20;

uses
  Forms,
  Rei_20 in 'REI_20.PAS' {Rei40_20};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_20, Rei40_20);
  Application.Run;
end.
